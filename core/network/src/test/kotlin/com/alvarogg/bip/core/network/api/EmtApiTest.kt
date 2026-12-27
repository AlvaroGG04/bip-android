package com.alvarogg.bip.core.network.api

import com.alvarogg.bip.core.network.EmtJson
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.ArriveDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import com.alvarogg.bip.core.network.dto.StopInfoDto
import com.alvarogg.bip.core.network.readFixture
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

/** Checks the Retrofit declarations against what EMT expects on the wire. */
class EmtApiTest {

    private val server = MockWebServer()
    private lateinit var api: EmtApi
    private lateinit var authApi: EmtAuthApi

    @Before
    fun setUp() {
        server.start()
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(EmtJson.asConverterFactory("application/json".toMediaType()))
            .build()
        api = retrofit.create()
        authApi = retrofit.create()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `getArrivals posts the EMT body to the arrivals path and reads the answer`() = runTest {
        server.enqueue(
            MockResponse(
                body = """
                    {"code": "00", "data": [{
                      "Arrive": [{"line": "27", "destination": "PLAZA CASTILLA", "estimateArrive": 153, "DistanceBus": 604}],
                      "StopInfo": [{"stopId": "72", "stopName": "Cibeles"}]
                    }]}
                """.trimIndent(),
            ),
        )

        val response = api.getArrivals("72", ArrivalsRequestDto(cultureInfo = "ES", incidencesDate = "20261209"))

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v2/transport/busemtmad/stops/72/arrives/", request.target)
        assertTrue(request.headers["Content-Type"].orEmpty().startsWith("application/json"))
        val expectedBody = buildJsonObject {
            put("cultureInfo", JsonPrimitive("ES"))
            put("DateTime_Referenced_Incidencies_YYYYMMDD", JsonPrimitive("20261209"))
            put("Text_StopRequired_YN", JsonPrimitive("Y"))
            put("Text_EstimationsRequired_YN", JsonPrimitive("Y"))
            put("Text_IncidencesRequired_YN", JsonPrimitive("N"))
        }
        assertEquals(expectedBody, EmtJson.parseToJsonElement(request.body!!.utf8()))
        assertEquals(
            EmtResponseDto(
                code = "00",
                data = listOf(
                    ArrivalsDataDto(
                        arrivals = listOf(ArriveDto("27", "PLAZA CASTILLA", estimateArrive = 153, distanceBus = 604)),
                        stopInfo = listOf(StopInfoDto(stopId = "72", stopName = "Cibeles")),
                    ),
                ),
            ),
            response,
        )
    }

    @Test
    fun `getStopsAround sends the point and the radius in the path and reads the stops`() = runTest {
        server.enqueue(
            MockResponse(
                body = """
                    {"code": "00", "data": [{
                      "stopId": 73, "stopName": "Cibeles", "metersToPoint": 57,
                      "geometry": {"type": "Point", "coordinates": [-3.692800526964468, 40.420142475537524]},
                      "lines": [{"label": "27", "nameA": "EMBAJADORES", "nameB": "PLAZA CASTILLA", "to": "A"}]
                    }]}
                """.trimIndent(),
            ),
        )

        val response = api.getStopsAround(longitude = -3.692139136326868, latitude = 40.420268054530624, radiusMeters = 500)

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v2/transport/busemtmad/stops/arroundxy/-3.692139136326868/40.420268054530624/500/", request.target)
        assertEquals("73", response.data.single().stopId)
        assertEquals(57, response.data.single().metersToPoint)
    }

    @Test
    fun `getStopsAround writes the coordinates with a dot even in a Spanish locale`() = runTest {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        try {
            server.enqueue(MockResponse(body = """{"code": "00", "data": []}"""))

            api.getStopsAround(longitude = -3.7, latitude = 40.4, radiusMeters = 500)

            assertEquals("/v2/transport/busemtmad/stops/arroundxy/-3.7/40.4/500/", server.takeRequest().target)
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `getLineRoute asks for the internal code and reads the streets of both directions`() = runTest {
        server.enqueue(
            MockResponse(
                body = """
                    {"code": "00", "data": {"label": "27", "line": "027", "itinerary": {
                      "toA": {"type": "FeatureCollection", "features": [{"geometry": {
                        "type": "MultiLineString", "coordinates": [[[-3.68, 40.46], [-3.69, 40.45]]]}}]},
                      "toB": null
                    }}}
                """.trimIndent(),
            ),
        )

        val itinerary = api.getLineRoute("027").data?.itinerary

        assertEquals("/v1/transport/busemtmad/lines/027/route/", server.takeRequest().target)
        assertEquals(
            listOf(listOf(listOf(-3.68, 40.46), listOf(-3.69, 40.45))),
            itinerary?.toA?.features?.single()?.geometry?.coordinates,
        )
        assertEquals(null, itinerary?.toB)
    }

    @Test
    fun `login sends the app credentials as headers to the v1 login path`() {
        server.enqueue(MockResponse(body = readFixture("login_success.json")))

        authApi.login(clientId = "test-client-id", passKey = "test-pass-key").execute().body()?.close()

        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/mobilitylabs/user/login/", request.target)
        assertEquals("test-client-id", request.headers["X-ClientId"])
        assertEquals("test-pass-key", request.headers["passKey"])
    }
}
