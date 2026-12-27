package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.toPointsColumn
import com.alvarogg.bip.core.data.mapper.toRoutePoints
import com.alvarogg.bip.core.data.mapper.toRoutes
import com.alvarogg.bip.core.database.route.LineRouteDao
import com.alvarogg.bip.core.database.route.LineRouteEntity
import com.alvarogg.bip.core.domain.repository.RoutesRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.RouteDirection
import com.alvarogg.bip.core.model.RouteId
import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.api.EmtApi
import java.time.Clock
import javax.inject.Inject
import kotlin.time.Duration.Companion.days

/**
 * Routes from EMT, kept in Room for [MAX_AGE]. An older copy is asked for again, but it is still
 * used if EMT does not answer: a detour is less likely than a bad connection at the stop.
 */
internal class RoutesRepositoryImpl @Inject constructor(
    private val api: EmtApi,
    private val dao: LineRouteDao,
    private val clock: Clock,
) : RoutesRepository {

    override suspend fun getRoute(id: RouteId): DataResult<List<Coordinates>> {
        val saved = dao.find(id.lineCode, id.direction.name)
        val savedPoints = saved?.points?.toRoutePoints().orEmpty()
        val isRecent = saved != null && clock.millis() - saved.savedAt in 0 until MAX_AGE.inWholeMilliseconds
        if (isRecent && savedPoints.isNotEmpty()) return DataResult.Success(savedPoints)

        val result = download(id)
        return if (result is DataResult.Error && savedPoints.isNotEmpty()) DataResult.Success(savedPoints) else result
    }

    /** One answer brings both directions, so both are saved. */
    private suspend fun download(id: RouteId): DataResult<List<Coordinates>> = emtCall {
        val response = api.getLineRoute(id.lineCode)
        when (response.code) {
            EmtCode.OK -> {
                val routes = response.data?.toRoutes().orEmpty()
                save(id.lineCode, routes)
                routes[id.direction]?.let { DataResult.Success(it) } ?: DataResult.Error(DataError.NOT_FOUND)
            }
            EmtCode.NO_DATA, EmtCode.NOT_FOUND -> DataResult.Error(DataError.NOT_FOUND)
            else -> DataResult.Error(DataError.SERVER, IllegalStateException("Unexpected EMT code ${response.code}"))
        }
    }

    private suspend fun save(lineCode: String, routes: Map<RouteDirection, List<Coordinates>>) {
        val now = clock.millis()
        dao.upsert(
            routes.map { (direction, points) ->
                LineRouteEntity(lineCode, direction.name, points.toPointsColumn(), savedAt = now)
            },
        )
    }

    internal companion object {
        val MAX_AGE = 7.days
    }
}
