package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.livebus.RouteToStop
import com.alvarogg.bip.core.domain.repository.RoutesRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.RouteId
import javax.inject.Inject

/** Gets the streets a bus follows until a stop; [DataError.NOT_FOUND] when the stop is not on its route. */
class GetRouteToStopUseCase @Inject constructor(
    private val repository: RoutesRepository,
) {

    suspend operator fun invoke(id: RouteId, stop: Coordinates): DataResult<RouteToStop> =
        when (val route = repository.getRoute(id)) {
            is DataResult.Success ->
                RouteToStop.of(route.data, stop)?.let { DataResult.Success(it) } ?: DataResult.Error(DataError.NOT_FOUND)
            is DataResult.Error -> route
        }
}
