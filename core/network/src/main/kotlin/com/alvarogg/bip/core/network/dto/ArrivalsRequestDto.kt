package com.alvarogg.bip.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body of the arrivals request. The serial names are EMT's own. */
@Serializable
data class ArrivalsRequestDto(
    /** Language of descriptive texts: "ES" or "EN". */
    @SerialName("cultureInfo")
    val cultureInfo: String,
    /** Reference date for incidents, formatted `yyyyMMdd`. */
    @SerialName("DateTime_Referenced_Incidencies_YYYYMMDD")
    val incidencesDate: String,
    @SerialName("Text_StopRequired_YN")
    val stopRequired: String = YES,
    @SerialName("Text_EstimationsRequired_YN")
    val estimationsRequired: String = YES,
    @SerialName("Text_IncidencesRequired_YN")
    val incidencesRequired: String = NO,
) {
    companion object {
        const val YES = "Y"
        const val NO = "N"
    }
}
