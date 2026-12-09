package com.alvarogg.bip.core.data

import com.alvarogg.bip.core.network.EmtJson
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto

/**
 * Reads `src/test/resources/emt/[name]`: official EMT examples (api_data.json). Cases without an
 * official example are written inline in each test instead.
 */
internal fun readFixture(name: String): String =
    checkNotNull(object {}.javaClass.getResource("/emt/$name")) { "Missing fixture emt/$name" }.readText()

/** Decodes an arrivals answer exactly as production does. */
internal fun arrivalsResponse(json: String): EmtResponseDto<ArrivalsDataDto> =
    EmtJson.decodeFromString(json)

/** Official EMT example: stop 62, ten buses, stop details and incidents. */
internal fun officialArrivalsExample(): EmtResponseDto<ArrivalsDataDto> =
    arrivalsResponse(readFixture("arrivals_stop_62.json"))
