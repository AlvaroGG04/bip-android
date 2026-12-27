package com.alvarogg.bip.feature.arrivals

import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArrivalItemMapperTest {

    @Test
    fun `under a minute is arriving`() {
        assertEquals(ArrivalEta.Arriving, arrivalEta(ArrivalEstimate.InSeconds(0), line = "27"))
        assertEquals(ArrivalEta.Arriving, arrivalEta(ArrivalEstimate.InSeconds(59), line = "27"))
    }

    @Test
    fun `minutes are rounded down`() {
        assertEquals(ArrivalEta.Minutes(1), arrivalEta(ArrivalEstimate.InSeconds(60), line = "27"))
        assertEquals(ArrivalEta.Minutes(1), arrivalEta(ArrivalEstimate.InSeconds(119), line = "27"))
        assertEquals(ArrivalEta.Minutes(2), arrivalEta(ArrivalEstimate.InSeconds(120), line = "27"))
        assertEquals(ArrivalEta.Minutes(44), arrivalEta(ArrivalEstimate.InSeconds(2699), line = "27"))
    }

    @Test
    fun `beyond the horizon is more than 45 minutes on day lines and 90 on night lines`() {
        assertEquals(ArrivalEta.BeyondHorizon(45), arrivalEta(ArrivalEstimate.BeyondHorizon, line = "27"))
        assertEquals(ArrivalEta.BeyondHorizon(90), arrivalEta(ArrivalEstimate.BeyondHorizon, line = "N1"))
        assertEquals(ArrivalEta.BeyondHorizon(90), arrivalEta(ArrivalEstimate.BeyondHorizon, line = "n22"))
    }

    @Test
    fun `no estimate is shown as such on any line, never as a horizon`() {
        assertEquals(ArrivalEta.NoEstimate, arrivalEta(ArrivalEstimate.Unavailable, line = "27"))
        assertEquals(ArrivalEta.NoEstimate, arrivalEta(ArrivalEstimate.Unavailable, line = "N22"))
    }

    @Test
    fun `keeps line and destination`() {
        val arrival = Arrival(line = "150", destination = "VIRGEN CORTIJO", estimate = ArrivalEstimate.InSeconds(248), distanceMeters = 1137)

        assertEquals(ArrivalItem("150", "VIRGEN CORTIJO", ArrivalEta.Minutes(4)), arrival.toArrivalItem())
    }

    @Test
    fun `only a bus three minutes away or less can be followed`() {
        fun followable(estimate: ArrivalEstimate, busId: String? = "577") =
            Arrival("27", "PLAZA CASTILLA", estimate, distanceMeters = 700, busId = busId).toArrivalItem().followableBusId

        assertEquals("577", followable(ArrivalEstimate.InSeconds(0)))
        assertEquals("577", followable(ArrivalEstimate.InSeconds(180)))
        assertNull(followable(ArrivalEstimate.InSeconds(181)))
        assertNull(followable(ArrivalEstimate.BeyondHorizon))
        assertNull(followable(ArrivalEstimate.Unavailable))
        assertNull(followable(ArrivalEstimate.InSeconds(60), busId = null))
    }
}
