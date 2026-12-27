package com.alvarogg.bip.feature.favorites.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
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

/** [onStopClick] opens the arrivals of the tapped stop; the app decides how to navigate. */
fun NavGraphBuilder.favoritesScreen(
    onStopClick: (stopId: String) -> Unit,
    topBarActions: @Composable RowScope.() -> Unit,
) {
    composable<FavoritesRoute> {
        FavoritesScreen(onStopClick = onStopClick, topBarActions = topBarActions)
    }
}
