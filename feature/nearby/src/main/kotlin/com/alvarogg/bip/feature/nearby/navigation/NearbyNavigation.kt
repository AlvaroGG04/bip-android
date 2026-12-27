package com.alvarogg.bip.feature.nearby.navigation

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.alvarogg.bip.feature.nearby.NearbyScreen
import kotlinx.serialization.Serializable

@Serializable
data object NearbyRoute

fun NavController.navigateToNearby(navOptions: NavOptions? = null) =
    navigate(route = NearbyRoute, navOptions = navOptions)

/**
 * [isMapAvailable] is false in a build without a Maps key, which shows only the list.
 * [onStopClick] opens the arrivals of the tapped stop; the app decides how to navigate.
 */
fun NavGraphBuilder.nearbyScreen(
    isMapAvailable: Boolean,
    onStopClick: (stopId: String) -> Unit,
    topBarActions: @Composable RowScope.() -> Unit,
) {
    composable<NearbyRoute> {
        NearbyScreen(isMapAvailable = isMapAvailable, onStopClick = onStopClick, topBarActions = topBarActions)
    }
}
