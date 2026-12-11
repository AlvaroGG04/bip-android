package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import com.alvarogg.bip.core.model.Arrival
import com.alvarogg.bip.core.model.ArrivalEstimate
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.model.map
import javax.inject.Inject

/** Gets the arrivals for a stop, soonest bus first. */
class GetStopArrivalsUseCase @Inject constructor(
    private val repository: ArrivalsRepository,
) {

    suspend operator fun invoke(stopId: String): DataResult<StopArrivals> {
        val id = stopId.trim()
        if (id.isEmpty()) return DataResult.Error(DataError.NOT_FOUND)

        return repository.getStopArrivals(id).map { stopArrivals ->
            stopArrivals.copy(arrivals = stopArrivals.arrivals.sortedWith(SOONEST_FIRST))
        }
    }

    private companion object {
        /** Estimated buses first, then those beyond the horizon, then those with no estimate. Stable for ties. */
        val SOONEST_FIRST: Comparator<Arrival> = compareBy { it.estimate.sortKey() }

        fun ArrivalEstimate.sortKey(): Long = when (this) {
            is ArrivalEstimate.InSeconds -> seconds.toLong()
            ArrivalEstimate.BeyondHorizon -> Long.MAX_VALUE - 1
            ArrivalEstimate.Unavailable -> Long.MAX_VALUE
        }
    }
}
