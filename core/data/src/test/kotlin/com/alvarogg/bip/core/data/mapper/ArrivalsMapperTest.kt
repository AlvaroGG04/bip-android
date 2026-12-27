package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.data.liveArrivalsStop72
import com.alvarogg.bip.core.data.officialArrivalsExample
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.model.RouteId
import com.alvarogg.bip.core.model.Stop
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.ArriveDto
import com.alvarogg.bip.core.network.dto.StopInfoDto
import com.alvarogg.bip.core.network.dto.StopLineDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class ArrivalsMapperTest {

    @Test
    fun `maps the official example of stop 62`() {
        val result = officialArrivalsExample().data.single().toStopArrivals()

        assertEquals(Stop(id = "62", name = "Castellana-Ministerio Interior"), result?.stop)
        assertEquals(
            listOf("45", "5", "150", "27", "27", "14", "14", "45", "150", "5"),
            result?.arrivals?.map { it.line },
        )
        assertEquals(
            Arrival(
                line = "45", destination = "REINA VICTORIA",
                estimate = ArrivalEstimate.InSeconds(71),
                distanceMeters = 363,
                busId = "6746",
                routeId = RouteId("045", RouteDirection.TO_B),
            ),
            result?.arrivals?.first(),
        )
        assertEquals(
            Arrival(
                line = "5", destination = "CHAMARTIN",
                estimate = ArrivalEstimate.InSeconds(74),
                distanceMeters = 319,
                busId = "4849",
                routeId = RouteId("005", RouteDirection.TO_B),
            ),
            result?.arrivals?.get(1),
        )
    }

    @Test
    fun `maps the live answer of stop 72, night buses without estimate included`() {
        val result = liveArrivalsStop72().data.single().toStopArrivals()

        assertEquals(Stop(id = "72", name = "Cibeles-Casa de América"), result?.stop)
        assertEquals(12, result?.arrivals?.size)
        assertEquals(
            Arrival(
                line = "N25", destination = "ALONSO MARTINEZ",
                estimate = ArrivalEstimate.InSeconds(968),
                distanceMeters = 3023,
                busId = "4914",
                routeId = RouteId("525", RouteDirection.TO_A),
            ),
            result?.arrivals?.first(),
        )
        // The last four came with estimateArrive 888888.
        assertEquals(
            listOf(
                Arrival(
                    line = "N22", destination = "BARRIO DE LA PAZ",
                    estimate = ArrivalEstimate.Unavailable,
                    distanceMeters = 12986,
                    busId = "4856",
                    routeId = RouteId("522", RouteDirection.TO_B),
                ),
                Arrival(
                    line = "N4", destination = "BARAJAS",
                    estimate = ArrivalEstimate.Unavailable,
                    distanceMeters = 19291,
                    busId = "2488",
                    routeId = RouteId("504", RouteDirection.TO_B),
                ),
                Arrival(
                    line = "N24", destination = "LAS TABLAS",
                    estimate = ArrivalEstimate.Unavailable,
                    distanceMeters = 34565,
                    busId = "2570",
                    routeId = RouteId("524", RouteDirection.TO_B),
                ),
                Arrival(
                    line = "N1", destination = "SANCHINARRO",
                    estimate = ArrivalEstimate.Unavailable,
                    distanceMeters = 15128,
                    busId = "2497",
                    routeId = RouteId("501", RouteDirection.TO_B),
                ),
            ),
            result?.arrivals?.takeLast(4),
        )
    }

    @Test
    fun `the stop has its position and each bus its number and route`() {
        val result = checkNotNull(officialArrivalsExample().data.single().toStopArrivals())

        assertEquals(Coordinates(latitude = 40.4292626043241, longitude = -3.68907087764756), result.coordinates)
        assertEquals(RouteId("045", RouteDirection.TO_B), result.arrivals.first().routeId)
        assertTrue(result.arrivals.all { !it.busId.isNullOrEmpty() && it.routeId != null })
    }

    @Test
    fun `the route uses the internal code of the line, not its label`() {
        val lines = listOf(
            StopLineDto(label = "1", line = "001", nameA = "CRISTO REY", nameB = "PROSPERIDAD", to = "A"),
            StopLineDto(label = "001", line = "361", nameA = "ATOCHA", nameB = "MONCLOA", to = "B"),
        )

        assertEquals(RouteId("001", RouteDirection.TO_A), ArriveDto(line = "1").toArrival(lines).routeId)
        assertEquals(RouteId("361", RouteDirection.TO_B), ArriveDto(line = "001").toArrival(lines).routeId)
        assertNull(ArriveDto(line = "27").toArrival(lines).routeId)
    }

    @Test
    fun `where a line has both directions the destination decides, or there is no route`() {
        val lines = listOf("A", "B").map {
            StopLineDto(label = "27", line = "027", nameA = "EMBAJADORES", nameB = "PLAZA CASTILLA", to = it)
        }

        fun route(destination: String) = ArriveDto(line = "27", destination = destination).toArrival(lines).routeId

        assertEquals(RouteId("027", RouteDirection.TO_A), route("EMBAJADORES "))
        assertEquals(RouteId("027", RouteDirection.TO_B), route("PLAZA CASTILLA"))
        assertNull(route("COCHERAS"))
    }

    @Test
    fun `999999 is beyond the estimation horizon`() {
        val arrival = ArriveDto(line = "N1", destination = "SANCHINARRO", estimateArrive = 999_999, distanceBus = 9000).toArrival()

        assertEquals(ArrivalEstimate.BeyondHorizon, arrival.estimate)
        assertEquals(9000, arrival.distanceMeters)
    }

    @Test
    fun `888888 is no estimate`() {
        val arrival = ArriveDto(line = "N22", destination = "BARRIO DE LA PAZ", estimateArrive = 888_888, distanceBus = 12986).toArrival()

        assertEquals(ArrivalEstimate.Unavailable, arrival.estimate)
        assertEquals(12986, arrival.distanceMeters)
    }

    @Test
    fun `negative, missing or out of range figures become unknown`() {
        val unknown = Arrival(line = "27", destination = "", estimate = ArrivalEstimate.Unavailable, distanceMeters = null)

        assertEquals(unknown, ArriveDto(line = "27", estimateArrive = -1, distanceBus = -5).toArrival())
        assertEquals(unknown, ArriveDto(line = "27").toArrival())
        assertEquals(unknown, ArriveDto(line = "27", estimateArrive = 1_000_000).toArrival())
    }

    @Test
    fun `a bus at the stop has zero seconds left`() {
        assertEquals(
            ArrivalEstimate.InSeconds(0),
            ArriveDto(line = "27", estimateArrive = 0, distanceBus = 0).toArrival().estimate,
        )
    }

    @Test
    fun `trims the padding EMT adds to texts`() {
        val data = ArrivalsDataDto(
            arrivals = listOf(ArriveDto(line = " 27 ", destination = "PLAZA CASTILLA   ", estimateArrive = 60, distanceBus = 200)),
            stopInfo = listOf(StopInfoDto(stopId = " 72", stopName = "Cibeles-Casa de America   ")),
        )

        assertEquals(
            StopArrivals(
                stop = Stop(id = "72", name = "Cibeles-Casa de America"),
                arrivals = listOf(
                    Arrival(line = "27", destination = "PLAZA CASTILLA", estimate = ArrivalEstimate.InSeconds(60), distanceMeters = 200),
                ),
            ),
            data.toStopArrivals(),
        )
    }

    @Test
    fun `a stop with no buses right now maps to an empty list`() {
        val data = ArrivalsDataDto(arrivals = emptyList(), stopInfo = listOf(StopInfoDto(stopId = "72", stopName = "Cibeles")))

        assertEquals(StopArrivals(Stop("72", "Cibeles"), emptyList()), data.toStopArrivals())
    }

    @Test
    fun `without stop details there is no stop`() {
        val data = ArrivalsDataDto(arrivals = listOf(ArriveDto(line = "27")), stopInfo = emptyList())

        assertNull(data.toStopArrivals())
    }

    @Test
    fun `the request asks for today's estimates with stop details and no incidents`() {
        val request = arrivalsRequest(date = LocalDate.of(2026, 12, 9), locale = Locale.forLanguageTag("es-ES"))

        assertEquals(
            ArrivalsRequestDto(
                cultureInfo = "ES",
                incidencesDate = "20261209",
                stopRequired = "Y",
                estimationsRequired = "Y",
                incidencesRequired = "N",
            ),
            request,
        )
    }

    @Test
    fun `texts come in Spanish only for Spanish locales`() {
        val date = LocalDate.of(2026, 1, 5)

        assertEquals("ES", arrivalsRequest(date, Locale.forLanguageTag("es-MX")).cultureInfo)
        assertEquals("EN", arrivalsRequest(date, Locale.UK).cultureInfo)
        assertEquals("EN", arrivalsRequest(date, Locale.forLanguageTag("ca-ES")).cultureInfo)
        assertEquals("20260105", arrivalsRequest(date, Locale.UK).incidencesDate)
    }
}
