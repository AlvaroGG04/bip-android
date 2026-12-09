package com.alvarogg.bip.core.network.api

import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

/** EMT MobilityLabs transport endpoints. The access token is added by the auth interceptor. */
interface EmtApi {

    /** Real-time arrivals for every line at [stopId]. */
    @POST("v2/transport/busemtmad/stops/{stopId}/arrives/")
    suspend fun getArrivals(
        @Path("stopId") stopId: String,
        @Body request: ArrivalsRequestDto,
    ): EmtResponseDto<ArrivalsDataDto>
}
