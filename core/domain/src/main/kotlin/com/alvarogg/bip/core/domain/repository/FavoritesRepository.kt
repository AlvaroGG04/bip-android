package com.alvarogg.bip.core.domain.repository

import com.alvarogg.bip.core.model.FavoriteStop
import kotlinx.coroutines.flow.Flow

/** The stops saved on this device. */
interface FavoritesRepository {

    /** The favourites, first saved first; emits again on every change. */
    fun observeFavorites(): Flow<List<FavoriteStop>>

    suspend fun isFavorite(stopId: String): Boolean

    /** Saves [favorite], replacing the one with the same stop if there is one. */
    suspend fun save(favorite: FavoriteStop)

    suspend fun remove(stopId: String)
}
