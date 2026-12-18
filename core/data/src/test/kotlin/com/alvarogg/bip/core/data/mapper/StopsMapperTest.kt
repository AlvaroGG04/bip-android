package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.data.liveStopsAroundCibeles
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopLine
import com.alvarogg.bip.core.network.dto.GeometryDto
import com.alvarogg.bip.core.network.dto.StopAroundDto
import com.alvarogg.bip.core.network.dto.StopLineDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopsMapperTest {

    private val cibeles = Coordinates(latitude = 40.420268054530624, longitude = -3.692139136326868)
    private val liveStops = liveStopsAroundCibeles().data.map { it.toNearbyStop(cibeles) }

    @Test
    fun `maps the live answer around Cibeles, closest first`() {
        assertEquals(13, liveStops.size)
        assertEquals(
            listOf(0, 57, 133, 169, 175, 177, 180, 185, 191, 194, 196, 252, 286),
            liveStops.map { it?.distanceMeters },
        )
    }

    @Test
    fun `reads stop 72 with its trimmed address and GeoJSON coordinates in the right order`() {
        val stop72 = liveStops.first()!!

        assertEquals(Stop(id = "72", name = "Cibeles-Casa de América"), stop72.stop)
        assertEquals("Pº de Recoletos, 2 (Pza. de Cibeles)", stop72.address)
        assertEquals(Coordinates(latitude = 40.420268054530624, longitude = -3.692139136326868), stop72.coordinates)
        assertEquals(14, stop72.lines.size)
        assertEquals(
            listOf(StopLine("14", "PIO XII"), StopLine("150", "VIRGEN CORTIJO"), StopLine("27", "PLAZA CASTILLA")),
            stop72.lines.take(3),
        )
    }

    @Test
    fun `the destination follows the direction, as in the arrivals of the same stop`() {
        val stop72 = liveStops.first()!!

        // Arrivals at stop 72 show N25 to ALONSO MARTINEZ: its terminus A.
        assertTrue(StopLine("N25", "ALONSO MARTINEZ") in stop72.lines)
        // Stop 68, on the other side of the street, has line 27 heading the other way.
        val stop68 = liveStops.single { it?.stop?.id == "68" }!!
        assertEquals(StopLine("27", "EMBAJADORES"), stop68.lines.single { it.label == "27" })
    }

    @Test
    fun `keeps the public label, so 001 and 1 are different lines`() {
        val stop69 = liveStops.single { it?.stop?.id == "69" }!!

        assertEquals(StopLine("001", "MONCLOA"), stop69.lines[0])
        assertEquals(StopLine("1", "CRISTO REY"), stop69.lines[1])
    }

    @Test
    fun `a circular line with one blank terminus uses the other one`() {
        val circular = StopLineDto(label = "C2", nameA = "CIRCULAR 2", nameB = " ", to = "B")

        assertEquals(StopLine("C2", "CIRCULAR 2"), circular.toStopLine())
    }

    @Test
    fun `a stop without a position is left out`() {
        assertNull(StopAroundDto(stopId = "72", geometry = null).toNearbyStop(cibeles))
        assertNull(StopAroundDto(stopId = "72", geometry = GeometryDto(coordinates = listOf(-3.69))).toNearbyStop(cibeles))
    }

    @Test
    fun `without EMT's distance it is computed from the center, matching EMT's figures`() {
        val withoutDistance = liveStopsAroundCibeles().data
            .filter { it.stopId in setOf("73", "161", "68") }
            .map { it.copy(metersToPoint = null).toNearbyStop(cibeles)!!.distanceMeters }

        // EMT says 57, 252 and 286 m for these stops.
        assertEquals(listOf(57, 252, 286), withoutDistance)
    }

    @Test
    fun `a blank address is no address`() {
        val stop = StopAroundDto(
            stopId = "72",
            address = "   ",
            geometry = GeometryDto(coordinates = listOf(-3.69, 40.42)),
            metersToPoint = 10,
        )

        assertEquals(
            NearbyStop(Stop("72", ""), address = null, Coordinates(40.42, -3.69), distanceMeters = 10, lines = emptyList()),
            stop.toNearbyStop(cibeles),
        )
    }
}
