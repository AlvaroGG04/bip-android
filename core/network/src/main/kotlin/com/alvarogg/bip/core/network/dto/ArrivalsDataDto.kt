package com.alvarogg.bip.core.network.dto

import com.alvarogg.bip.core.network.serialization.EmtLenientStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** `data[0]` of an arrivals response. */
@Serializable
data class ArrivalsDataDto(
    @SerialName("Arrive")
    val arrivals: List<ArriveDto> = emptyList(),
    @SerialName("StopInfo")
    val stopInfo: List<StopInfoDto> = emptyList(),
)

/** One bus on its way to the stop. */
@Serializable
data class ArriveDto(
    /** Line label as riders know it, e.g. "27" or "N1". */
    @Serializable(with = EmtLenientStringSerializer::class)
    val line: String,
    val destination: String = "",
    /** Seconds to arrival, or one of the codes below when EMT has no time for the bus. */
    val estimateArrive: Int? = null,
    /** Meters from the bus to the stop. */
    @SerialName("DistanceBus")
    val distanceBus: Int? = null,
    /**
     * Fleet number of the bus. EMT also sends its `geometry`, left out on purpose: it changes only
     * every four minutes (see docs/DECISIONS.md).
     */
    @Serializable(with = EmtLenientStringSerializer::class)
    val bus: String? = null,
) {
    companion object {
        /** More than 45 minutes away (90 for night lines), per the EMT docs. */
        const val BEYOND_HORIZON_SECONDS = 999_999

        /**
         * No estimate. Not in the EMT docs: seen live on 2026-12-11 on the second bus of night
         * lines, 13 to 35 km from the stop.
         */
        const val NO_ESTIMATE_SECONDS = 888_888
    }
}

/** Stop details, present when the request sets `Text_StopRequired_YN` to "Y". */
@Serializable
data class StopInfoDto(
    @Serializable(with = EmtLenientStringSerializer::class)
    val stopId: String,
    val stopName: String = "",
    val geometry: GeometryDto? = null,
    val lines: List<StopLineDto> = emptyList(),
)
