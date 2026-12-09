package com.alvarogg.bip.feature.arrivals

import com.alvarogg.bip.core.model.Arrival
import org.junit.Assert.assertEquals
import org.junit.Test

class ArrivalItemMapperTest {

    @Test
    fun `under a minute is arriving`() {
        assertEquals(ArrivalEta.Arriving, arrivalEta(secondsToArrival = 0, line = "27"))
        assertEquals(ArrivalEta.Arriving, arrivalEta(secondsToArrival = 59, line = "27"))
    }

    @Test
    fun `minutes are rounded down`() {
        assertEquals(ArrivalEta.Minutes(1), arrivalEta(secondsToArrival = 60, line = "27"))
        assertEquals(ArrivalEta.Minutes(1), arrivalEta(secondsToArrival = 119, line = "27"))
        assertEquals(ArrivalEta.Minutes(2), arrivalEta(secondsToArrival = 120, line = "27"))
        assertEquals(ArrivalEta.Minutes(44), arrivalEta(secondsToArrival = 2699, line = "27"))
    }

    @Test
    fun `no estimate is beyond 45 minutes on day lines and 90 on night lines`() {
        assertEquals(ArrivalEta.BeyondHorizon(45), arrivalEta(secondsToArrival = null, line = "27"))
        assertEquals(ArrivalEta.BeyondHorizon(90), arrivalEta(secondsToArrival = null, line = "N1"))
        assertEquals(ArrivalEta.BeyondHorizon(90), arrivalEta(secondsToArrival = null, line = "n22"))
    }

    @Test
    fun `keeps line and destination`() {
        val arrival = Arrival(line = "150", destination = "VIRGEN CORTIJO", secondsToArrival = 248, distanceMeters = 1137)

        assertEquals(ArrivalItem("150", "VIRGEN CORTIJO", ArrivalEta.Minutes(4)), arrival.toArrivalItem())
    }
}
