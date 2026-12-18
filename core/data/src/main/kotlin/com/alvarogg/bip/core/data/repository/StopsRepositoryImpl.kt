package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.toNearbyStop
import com.alvarogg.bip.core.domain.repository.StopsRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.api.EmtApi
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import com.alvarogg.bip.core.network.dto.StopAroundDto
import javax.inject.Inject

/** Stops from EMT MobilityLabs, reusing the session and token handling of the arrivals calls. */
internal class StopsRepositoryImpl @Inject constructor(
    private val api: EmtApi,
) : StopsRepository {

    override suspend fun getStopsAround(center: Coordinates, radiusMeters: Int): DataResult<List<NearbyStop>> =
        emtCall {
            api.getStopsAround(longitude = center.longitude, latitude = center.latitude, radiusMeters = radiusMeters)
                .toResult(center)
        }

    private fun EmtResponseDto<StopAroundDto>.toResult(center: Coordinates): DataResult<List<NearbyStop>> =
        when (code) {
            EmtCode.OK -> DataResult.Success(data.mapNotNull { it.toNearbyStop(center) })
            // No stop in the radius: "01" without a `data` field, not "00" with an empty list.
            EmtCode.NO_DATA -> DataResult.Success(emptyList())
            else -> DataResult.Error(DataError.SERVER, IllegalStateException("Unexpected EMT code $code"))
        }
}
