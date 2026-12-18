package com.alvarogg.bip.core.domain.repository

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.NearbyStop

/** Source of bus stop information. */
interface StopsRepository {

    /** Stops within [radiusMeters] of [center]; an empty list when there are none. */
    suspend fun getStopsAround(center: Coordinates, radiusMeters: Int): DataResult<List<NearbyStop>>
}
