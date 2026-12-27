package com.alvarogg.bip.core.testing

import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.model.FavoriteStop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory favourites that behave like the Room ones: ordered, and emitting on every change. */
class FakeFavoritesRepository(initial: List<FavoriteStop> = emptyList()) : FavoritesRepository {

    val favorites = MutableStateFlow(initial)

    override fun observeFavorites(): Flow<List<FavoriteStop>> = favorites

    override suspend fun isFavorite(stopId: String): Boolean = favorites.value.any { it.stop.id == stopId }

    override suspend fun save(favorite: FavoriteStop) = favorites.update { current ->
        (current.filterNot { it.stop.id == favorite.stop.id } + favorite).sortedBy { it.savedAtMillis }
    }

    override suspend fun remove(stopId: String) = favorites.update { current ->
        current.filterNot { it.stop.id == stopId }
    }
}
