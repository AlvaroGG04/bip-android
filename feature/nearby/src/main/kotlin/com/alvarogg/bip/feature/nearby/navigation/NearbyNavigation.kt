package com.alvarogg.bip.feature.nearby.navigation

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

/** [onStopClick] opens the arrivals of the tapped stop; the app decides how to navigate. */
fun NavGraphBuilder.nearbyScreen(onStopClick: (stopId: String) -> Unit) {
    composable<NearbyRoute> {
        NearbyScreen(onStopClick = onStopClick)
    }
}
