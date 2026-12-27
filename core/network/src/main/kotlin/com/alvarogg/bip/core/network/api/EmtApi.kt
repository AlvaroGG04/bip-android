package com.alvarogg.bip.core.network.api

import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.ArrivalsRequestDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import com.alvarogg.bip.core.network.dto.LineRouteResponseDto
import com.alvarogg.bip.core.network.dto.StopAroundDto
import retrofit2.http.Body
import retrofit2.http.GET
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

    /**
     * Stops within [radiusMeters] of a point. The coordinates go into the path as
     * `Double.toString()`, which always uses a dot, whatever the device language.
     */
    @GET("v2/transport/busemtmad/stops/arroundxy/{longitude}/{latitude}/{radius}/")
    suspend fun getStopsAround(
        @Path("longitude") longitude: Double,
        @Path("latitude") latitude: Double,
        @Path("radius") radiusMeters: Int,
    ): EmtResponseDto<StopAroundDto>

    /** Streets of a line in both directions, by its internal code ("027"). About 100 KB. */
    @GET("v1/transport/busemtmad/lines/{lineCode}/route/")
    suspend fun getLineRoute(@Path("lineCode") lineCode: String): LineRouteResponseDto
}
