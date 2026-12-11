package com.alvarogg.bip.core.data

import com.alvarogg.bip.core.network.EmtJson
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto

/**
 * Reads `src/test/resources/emt/[name]`: official EMT examples (api_data.json) or answers seen on
 * the live API on 2026-12-11. Cases with neither are written inline in each test instead.
 */
internal fun readFixture(name: String): String =
    checkNotNull(object {}.javaClass.getResource("/emt/$name")) { "Missing fixture emt/$name" }.readText()

/** Decodes an arrivals answer exactly as production does. */
internal fun arrivalsResponse(json: String): EmtResponseDto<ArrivalsDataDto> =
    EmtJson.decodeFromString(json)

/** Official EMT example: stop 62, ten buses, stop details and incidents. */
internal fun officialArrivalsExample(): EmtResponseDto<ArrivalsDataDto> =
    arrivalsResponse(readFixture("arrivals_stop_62.json"))

/** Live answer for stop 72 at 01:11: twelve night buses, four of them with code 888888. */
internal fun liveArrivalsStop72(): EmtResponseDto<ArrivalsDataDto> =
    arrivalsResponse(readFixture("arrivals_stop_72.json"))

/** Live answer for stop 99999, which does not exist: code "80" with HTTP 200. */
internal fun liveUnknownStop(): EmtResponseDto<ArrivalsDataDto> =
    arrivalsResponse(readFixture("arrivals_unknown_stop.json"))
