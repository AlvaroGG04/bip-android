package com.alvarogg.bip.core.domain.usecase

import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop
import java.time.Clock
import javax.inject.Inject

/** The star button: saves the stop as a favourite, or removes it if it already is one. */
class ToggleFavoriteStopUseCase @Inject constructor(
    private val repository: FavoritesRepository,
    private val clock: Clock,
) {

    suspend operator fun invoke(stop: Stop) {
        if (repository.isFavorite(stop.id)) {
            repository.remove(stop.id)
        } else {
            repository.save(FavoriteStop(stop, savedAtMillis = clock.millis()))
        }
    }
}
