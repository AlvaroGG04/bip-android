package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.toEntity
import com.alvarogg.bip.core.data.mapper.toFavoriteStop
import com.alvarogg.bip.core.database.favorite.FavoriteStopDao
import com.alvarogg.bip.core.domain.repository.FavoritesRepository
import com.alvarogg.bip.core.model.FavoriteStop
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Favourites kept in Room, so they are there without a connection. */
internal class FavoritesRepositoryImpl @Inject constructor(
    private val dao: FavoriteStopDao,
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<FavoriteStop>> =
        dao.observeAll().map { favorites -> favorites.map { it.toFavoriteStop() } }

    override suspend fun isFavorite(stopId: String): Boolean = dao.exists(stopId)

    override suspend fun save(favorite: FavoriteStop) = dao.upsert(favorite.toEntity())

    override suspend fun remove(stopId: String) = dao.delete(stopId)
}
