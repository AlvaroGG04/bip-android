package com.alvarogg.bip.core.network

import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.ArriveDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import com.alvarogg.bip.core.network.dto.GeometryDto
import com.alvarogg.bip.core.network.dto.LoginDataDto
import com.alvarogg.bip.core.network.dto.StopAroundDto
import com.alvarogg.bip.core.network.dto.StopInfoDto
import com.alvarogg.bip.core.network.dto.StopLineDto
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class EmtDtoParsingTest {

    @Test
    fun `reads the live first login`() {
        val response = EmtJson.decodeFromString<EmtResponseDto<LoginDataDto>>(readFixture("login_success.json"))

        assertEquals(EmtCode.OK, response.code)
        assertEquals(LoginDataDto(accessToken = FIXTURE_TOKEN, tokenSecExpiration = 86_400), response.data.single())
    }

    @Test
    fun `reads the live repeated login, which extends the same token`() {
        val response = EmtJson.decodeFromString<EmtResponseDto<LoginDataDto>>(readFixture("login_token_extended.json"))

        assertEquals(EmtCode.TOKEN_EXTENDED, response.code)
        assertEquals(LoginDataDto(accessToken = FIXTURE_TOKEN, tokenSecExpiration = 86_400), response.data.single())
    }

    @Test
    fun `reads the live token rejection`() {
        val response = EmtJson.decodeFromString<EmtResponseDto<ArrivalsDataDto>>(readFixture("arrivals_invalid_token.json"))

        assertEquals(EmtCode.NOT_FOUND, response.code)
        assertEquals(emptyList<ArrivalsDataDto>(), response.data)
    }

    @Test
    fun `a description sent as a list of translations does not break the envelope`() {
        // Envelope of the live answer for a stop that does not exist.
        val json = """
            {"code": "80",
             "description": [{"ES": "Parada no disponible actualmente o inexistente"}, {"EN": "Bus Stop disabled or not exists"}],
             "datetime": "2026-12-11T01:11:09.121272",
             "data": [{"Arrive": [], "StopInfo": [], "ExtraInfo": [], "Incident": {}}]}
        """.trimIndent()

        val response = EmtJson.decodeFromString<EmtResponseDto<ArrivalsDataDto>>(json)

        assertEquals(
            EmtResponseDto(code = "80", datetime = "2026-12-11T01:11:09.121272", data = listOf(ArrivalsDataDto())),
            response,
        )
    }

    @Test
    fun `reads the rejected login seen on the live API`() {
        val response = EmtJson.decodeFromString<EmtResponseDto<LoginDataDto>>(readFixture("login_rejected.json"))

        assertEquals("84", response.code)
        assertEquals(emptyList<LoginDataDto>(), response.data)
    }

    @Test
    fun `accepts numbers sent as JSON strings and identifiers sent as JSON numbers`() {
        // EMT's docs type estimateArrive as String while its examples send numbers: accept both.
        val json = """{"line": 45, "destination": "REINA VICTORIA", "estimateArrive": "71", "DistanceBus": "363"}"""

        val arrive = EmtJson.decodeFromString<ArriveDto>(json)

        assertEquals(ArriveDto(line = "45", destination = "REINA VICTORIA", estimateArrive = 71, distanceBus = 363), arrive)
    }

    @Test
    fun `missing or null optional fields fall back to their defaults`() {
        val json = """{"code": "00", "data": [{"Arrive": [{"line": "5"}], "StopInfo": null}]}"""

        val response = EmtJson.decodeFromString<EmtResponseDto<ArrivalsDataDto>>(json)

        assertEquals(
            EmtResponseDto(
                code = "00",
                data = listOf(ArrivalsDataDto(arrivals = listOf(ArriveDto(line = "5")), stopInfo = emptyList())),
            ),
            response,
        )
    }

    @Test
    fun `reads a stop around a point as EMT sends it live`() {
        // Stop 72 from the live answer (core/data fixture stops_around_cibeles.json), two lines kept.
        val json = """
            {"stopId": 72,
             "geometry": {"type": "Point", "coordinates": [-3.692139136326868, 40.420268054530624]},
             "stopName": "Cibeles-Casa de América",
             "address": "Pº de Recoletos, 2 (Pza. de Cibeles)                   ",
             "metersToPoint": 0,
             "lines": [
               {"line": "027", "label": "27", "nameA": "EMBAJADORES", "nameB": "PLAZA CASTILLA", "metersFromHeader": 2976, "to": "B"},
               {"line": "525", "label": "N25", "nameA": "ALONSO MARTINEZ", "nameB": "VILLA VALLECAS", "metersFromHeader": 8503, "to": "A"}
             ]}
        """.trimIndent()

        val stop = EmtJson.decodeFromString<StopAroundDto>(json)

        assertEquals(
            StopAroundDto(
                stopId = "72",
                stopName = "Cibeles-Casa de América",
                address = "Pº de Recoletos, 2 (Pza. de Cibeles)                   ",
                geometry = GeometryDto(type = "Point", coordinates = listOf(-3.692139136326868, 40.420268054530624)),
                metersToPoint = 0,
                lines = listOf(
                    StopLineDto(label = "27", nameA = "EMBAJADORES", nameB = "PLAZA CASTILLA", to = "B", line = "027"),
                    StopLineDto(label = "N25", nameA = "ALONSO MARTINEZ", nameB = "VILLA VALLECAS", to = "A", line = "525"),
                ),
            ),
            stop,
        )
    }

    @Test
    fun `stop id sent as a JSON number is read as text`() {
        val stopInfo = EmtJson.decodeFromString<StopInfoDto>("""{"stopId": 72, "stopName": "Cibeles"}""")

        assertEquals(StopInfoDto(stopId = "72", stopName = "Cibeles"), stopInfo)
    }

    @Test
    fun `arrivals request is serialized with all five EMT fields, defaults included`() {
        val json = EmtJson.encodeToString(ArrivalsRequestDto(cultureInfo = "ES", incidencesDate = "20261209"))

        val expected = buildJsonObject {
            put("cultureInfo", JsonPrimitive("ES"))
            put("DateTime_Referenced_Incidencies_YYYYMMDD", JsonPrimitive("20261209"))
            put("Text_StopRequired_YN", JsonPrimitive("Y"))
            put("Text_EstimationsRequired_YN", JsonPrimitive("Y"))
            put("Text_IncidencesRequired_YN", JsonPrimitive("N"))
        }
        assertEquals(expected, EmtJson.parseToJsonElement(json))
    }
}
