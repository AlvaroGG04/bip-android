package com.alvarogg.bip.core.domain.repository

import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.RouteId

/** The streets each line follows. They rarely change, so they are kept on the device. */
interface RoutesRepository {

    /** Points of the route in the order the bus follows them, or [DataError.NOT_FOUND] if there is none. */
    suspend fun getRoute(id: RouteId): DataResult<List<Coordinates>>
}
