package com.alvarogg.bip.core.domain.repository

import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.StopArrivals

/** Source of real-time bus arrivals. */
interface ArrivalsRepository {

    /**
     * Real-time arrivals for the stop with [stopId].
     *
     * Returns [DataError.NOT_FOUND] when the stop does not exist, and a success with an empty
     * arrivals list when the stop exists but no bus is expected.
     */
    suspend fun getStopArrivals(stopId: String): DataResult<StopArrivals>
}
