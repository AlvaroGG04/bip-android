package com.alvarogg.bip.feature.nearby

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopLine
import org.junit.Assert.assertEquals
import org.junit.Test

class NearbyStopItemMapperTest {

    @Test
    fun `keeps what the card shows, with each line label once`() {
        val stop = NearbyStop(
            stop = Stop(id = "73", name = "Cibeles"),
            address = "Pº de Recoletos, 1",
            coordinates = Coordinates(40.420142, -3.692800),
            distanceMeters = 57,
            lines = listOf(StopLine("27", "PLAZA CASTILLA"), StopLine("27", "EMBAJADORES"), StopLine("N25", "VILLA VALLECAS")),
        )

        assertEquals(
            NearbyStopItem(stopId = "73", name = "Cibeles", address = "Pº de Recoletos, 1", coordinates = Coordinates(40.420142, -3.692800), distanceMeters = 57, lines = listOf("27", "N25")),
            stop.toNearbyStopItem(),
        )
    }
}
