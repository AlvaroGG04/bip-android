package com.alvarogg.bip.feature.favorites.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.alvarogg.bip.feature.favorites.FavoritesScreen
import kotlinx.serialization.Serializable

@Serializable
data object FavoritesRoute

fun NavController.navigateToFavorites(navOptions: NavOptions? = null) =
    navigate(route = FavoritesRoute, navOptions = navOptions)

fun NavGraphBuilder.favoritesScreen() {
    composable<FavoritesRoute> {
        FavoritesScreen()
    }
}
