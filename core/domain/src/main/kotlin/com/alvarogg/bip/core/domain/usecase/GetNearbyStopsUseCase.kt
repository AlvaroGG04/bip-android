package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.order.LineLabelOrder
import com.alvarogg.bip.core.domain.repository.StopsRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.NearbyStop
import com.alvarogg.bip.core.model.map
import javax.inject.Inject

/**
 * Gets the stops within [RADIUS_METERS] of `center`, each line once in [LineLabelOrder]. Distances
 * and order are measured from `from`: the user, even when the search is around another area.
 */
class GetNearbyStopsUseCase @Inject constructor(
    private val repository: StopsRepository,
) {

    suspend operator fun invoke(center: Coordinates, from: Coordinates = center): DataResult<List<NearbyStop>> =
        repository.getStopsAround(center, RADIUS_METERS).map { stops ->
            stops
                // The repository measures from the center of the search.
                .map { if (from == center) it else it.copy(distanceMeters = from.distanceTo(it.coordinates)) }
                // EMT already sorts by distance; sorting here keeps that a rule of the app.
                .sortedBy { it.distanceMeters }
                .map { stop ->
                    stop.copy(
                        lines = stop.lines
                            // A stop at the start of a line lists it once per direction: show it once.
                            .distinctBy { it.label }
                            // EMT sends text order (1, 146, 15, 2…); riders look for lines by number.
                            .sortedWith(compareBy(LineLabelOrder) { it.label }),
                    )
                }
        }

    companion object {
        /** Short walk: enough for several stops downtown, still close in the outskirts. */
        const val RADIUS_METERS = 500
    }
}
