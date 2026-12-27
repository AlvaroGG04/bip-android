package com.alvarogg.bip.feature.favorites

import com.alvarogg.bip.core.model.FavoriteStop

/** Everything the favourites screen shows. */
data class FavoritesUiState(
    val content: FavoritesContent = FavoritesContent.Loading,
    /** The stop just removed, while the "undo" snackbar is up. */
    val removed: FavoriteStop? = null,
)

sealed interface FavoritesContent {

    /** Reading the database: usually too short to see. */
    data object Loading : FavoritesContent

    data object Empty : FavoritesContent

    /** The saved stops, first saved first. */
    data class Success(val favorites: List<FavoriteStop>) : FavoritesContent

    /** The database could not be read. */
    data object Error : FavoritesContent
}
