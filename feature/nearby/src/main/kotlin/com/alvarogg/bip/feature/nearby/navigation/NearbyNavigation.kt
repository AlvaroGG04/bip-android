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

fun NavGraphBuilder.nearbyScreen() {
    composable<NearbyRoute> {
        NearbyScreen()
    }
}
